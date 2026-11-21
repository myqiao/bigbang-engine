program Prei_07;

uses
  Forms,
  Rei_07 in 'REI_07.PAS' {Rei40_07};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_07, Rei40_07);
  Application.Run;
end.
