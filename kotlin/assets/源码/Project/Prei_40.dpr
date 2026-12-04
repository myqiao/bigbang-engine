program Prei_40;

uses
  Forms,
  Rei_40 in 'Rei_40.pas' {Rei40_40};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_40, Rei40_40);
  Application.Run;
end.
