program Prei_33;

uses
  Forms,
  Rei_33 in 'REI_33.PAS' {Rei40_33};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_33, Rei40_33);
  Application.Run;
end.
